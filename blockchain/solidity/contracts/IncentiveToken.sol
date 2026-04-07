// SPDX-License-Identifier: MIT
pragma solidity ^0.8.0;

/**
 * @title IncentiveToken
 * @dev 简易版通证激励合约模型 (类似 ERC-20 标准)
 */
contract IncentiveToken {
    address public owner;
    string public name = "TDS Incentive Token";
    string public symbol = "TDST";
    uint8 public decimals = 18;
    uint256 public totalSupply;

    struct RewardReceipt {
        string rewardId;
        string contractId;
        address recipient;
        uint256 amount;
        uint256 mintedAt;
        bool exists;
    }

    mapping(address => uint256) public balanceOf;
    mapping(address => bool) public minters;
    mapping(string => RewardReceipt) private rewardReceipts;

    event Transfer(address indexed from, address indexed to, uint256 value);
    event Mint(address indexed to, uint256 value);
    event RewardRecorded(string indexed rewardId, string indexed contractId, address indexed to, uint256 value);
    event MinterUpdated(address indexed minter, bool enabled);
    event OwnershipTransferred(address indexed previousOwner, address indexed newOwner);

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can perform this action");
        _;
    }

    modifier onlyMinter() {
        require(minters[msg.sender], "Only authorized minter can perform this action");
        _;
    }

    // 部署时发行通证数量
    constructor(uint256 _initialSupply) {
        owner = msg.sender;
        minters[msg.sender] = true;
        emit MinterUpdated(msg.sender, true);
        uint256 supply = _initialSupply * 10 ** uint256(decimals);
        totalSupply = supply;
        balanceOf[msg.sender] = supply;
        emit Mint(msg.sender, supply);
    }

    function setMinter(address _minter, bool _enabled) public onlyOwner {
        require(_minter != address(0), "Minter must be a valid address");
        minters[_minter] = _enabled;
        emit MinterUpdated(_minter, _enabled);
    }

    function transferOwnership(address _newOwner) public onlyOwner {
        require(_newOwner != address(0), "New owner must be a valid address");
        emit OwnershipTransferred(owner, _newOwner);
        owner = _newOwner;
    }

    // 节点调用转账给另一节点
    function transfer(address _to, uint256 _value) public returns (bool success) {
        require(_to != address(0), "Recipient must be a valid address");
        require(balanceOf[msg.sender] >= _value, "Insufficient balance");
        balanceOf[msg.sender] -= _value;
        balanceOf[_to] += _value;
        emit Transfer(msg.sender, _to, _value);
        return true;
    }

    // 中心化/网关 奖励数据节点（提供优质资产服务）
    function rewardNode(address _node, uint256 _amount) public onlyMinter {
        _mint(_node, _amount);
    }

    function rewardTransfer(
        string memory _rewardId,
        string memory _contractId,
        address _node,
        uint256 _amount
    ) public onlyMinter {
        require(bytes(_rewardId).length > 0, "Reward ID must not be empty");
        require(!rewardReceipts[_rewardId].exists, "Reward already processed");

        uint256 mintedAmount = _mint(_node, _amount);
        rewardReceipts[_rewardId] = RewardReceipt({
            rewardId: _rewardId,
            contractId: _contractId,
            recipient: _node,
            amount: mintedAmount,
            mintedAt: block.timestamp,
            exists: true
        });

        emit RewardRecorded(_rewardId, _contractId, _node, mintedAmount);
    }

    function getRewardReceipt(string memory _rewardId)
        public
        view
        returns (
            string memory contractId,
            address recipient,
            uint256 amount,
            uint256 mintedAt,
            bool exists
        )
    {
        RewardReceipt storage receipt = rewardReceipts[_rewardId];
        return (receipt.contractId, receipt.recipient, receipt.amount, receipt.mintedAt, receipt.exists);
    }

    function _mint(address _node, uint256 _amount) internal returns (uint256 mintedAmount) {
        require(_node != address(0), "Node must be a valid address");
        mintedAmount = _amount * 10 ** uint256(decimals);
        totalSupply += mintedAmount;
        balanceOf[_node] += mintedAmount;
        emit Mint(_node, mintedAmount);
    }
}
