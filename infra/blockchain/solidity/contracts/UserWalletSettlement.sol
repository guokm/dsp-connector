// SPDX-License-Identifier: MIT
pragma solidity ^0.8.0;

/**
 * @title UserWalletSettlement
 * @dev 记录 Connector 平台向用户数字钱包分账的链上事实
 */
contract UserWalletSettlement {
    address public owner;
    mapping(address => bool) public recorders;

    struct SettlementRecord {
        string settlementId;
        string transferId;
        string contractId;
        string assetId;
        string connectorId;
        string publisherUserId;
        string walletUserId;
        address walletAddress;
        uint256 amount;
        uint256 ratioBps;
        uint256 recordedAt;
        bool exists;
    }

    mapping(string => SettlementRecord) private settlements;

    event SettlementRecorded(
        string indexed settlementId,
        string indexed contractId,
        string indexed walletUserId,
        address walletAddress,
        uint256 amount,
        uint256 ratioBps,
        string connectorId
    );
    event RecorderUpdated(address indexed recorder, bool enabled);
    event OwnershipTransferred(address indexed previousOwner, address indexed newOwner);

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can perform this action");
        _;
    }

    modifier onlyRecorder() {
        require(recorders[msg.sender], "Only authorized recorder can perform this action");
        _;
    }

    constructor() {
        owner = msg.sender;
        recorders[msg.sender] = true;
        emit RecorderUpdated(msg.sender, true);
    }

    function setRecorder(address _recorder, bool _enabled) public onlyOwner {
        require(_recorder != address(0), "Recorder must be a valid address");
        recorders[_recorder] = _enabled;
        emit RecorderUpdated(_recorder, _enabled);
    }

    function transferOwnership(address _newOwner) public onlyOwner {
        require(_newOwner != address(0), "New owner must be a valid address");
        emit OwnershipTransferred(owner, _newOwner);
        owner = _newOwner;
    }

    function recordSettlement(
        string memory _settlementId,
        string memory _transferId,
        string memory _contractId,
        string memory _assetId,
        string memory _connectorId,
        string memory _publisherUserId,
        string memory _walletUserId,
        address _walletAddress,
        uint256 _amount,
        uint256 _ratioBps
    ) public onlyRecorder {
        require(bytes(_settlementId).length > 0, "Settlement ID must not be empty");
        require(bytes(_walletUserId).length > 0, "Wallet user ID must not be empty");
        require(_walletAddress != address(0), "Wallet address must be valid");
        require(!settlements[_settlementId].exists, "Settlement already recorded");

        settlements[_settlementId] = SettlementRecord({
            settlementId: _settlementId,
            transferId: _transferId,
            contractId: _contractId,
            assetId: _assetId,
            connectorId: _connectorId,
            publisherUserId: _publisherUserId,
            walletUserId: _walletUserId,
            walletAddress: _walletAddress,
            amount: _amount,
            ratioBps: _ratioBps,
            recordedAt: block.timestamp,
            exists: true
        });

        emit SettlementRecorded(
            _settlementId,
            _contractId,
            _walletUserId,
            _walletAddress,
            _amount,
            _ratioBps,
            _connectorId
        );
    }

    function getSettlement(string memory _settlementId)
        public
        view
        returns (
            string memory transferId,
            string memory contractId,
            string memory assetId,
            string memory connectorId,
            string memory publisherUserId,
            string memory walletUserId,
            address walletAddress,
            uint256 amount,
            uint256 ratioBps,
            uint256 recordedAt,
            bool exists
        )
    {
        SettlementRecord storage record = settlements[_settlementId];
        return (
            record.transferId,
            record.contractId,
            record.assetId,
            record.connectorId,
            record.publisherUserId,
            record.walletUserId,
            record.walletAddress,
            record.amount,
            record.ratioBps,
            record.recordedAt,
            record.exists
        );
    }
}
