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

    mapping(address => uint256) public balanceOf;
    mapping(address => bool) public minters;

    event Transfer(address indexed from, address indexed to, uint256 value);
    event Mint(address indexed to, uint256 value);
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
        require(_node != address(0), "Node must be a valid address");
        uint256 supplyAmount = _amount * 10 ** uint256(decimals);
        totalSupply += supplyAmount;
        balanceOf[_node] += supplyAmount;
        emit Mint(_node, supplyAmount);
    }
}
